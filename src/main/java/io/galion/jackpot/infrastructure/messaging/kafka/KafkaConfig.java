package io.galion.jackpot.infrastructure.messaging.kafka;

import io.galion.jackpot.domain.exception.JackpotNotFoundException;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;

@Configuration
class KafkaConfig {

    private static final long RETRY_INTERVAL_MS = 1_000;
    private static final long RETRY_ATTEMPTS = 3;

    @Bean
    NewTopic betsTopic(KafkaTopics topics) {
        return TopicBuilder.name(topics.bets()).partitions(topics.partitions()).replicas(1).build();
    }

    @Bean
    NewTopic betsDeadLetterTopic(KafkaTopics topics) {
        return TopicBuilder.name(topics.betsDeadLetter()).partitions(1).replicas(1).build();
    }

    /** Reuses the Boot-configured consumer settings (bootstrap servers, group, offsets) with a typed JSON deserializer. */
    @Bean
    ConcurrentKafkaListenerContainerFactory<String, BetPlacedMessage> betListenerContainerFactory(
        ConsumerFactory<?, ?> bootConsumerFactory, JsonMapper mapper, DefaultErrorHandler betErrorHandler) {
        var valueDeserializer = new ErrorHandlingDeserializer<>(new JacksonJsonDeserializer<>(BetPlacedMessage.class, mapper));
        var consumerFactory = new DefaultKafkaConsumerFactory<>(
            bootConsumerFactory.getConfigurationProperties(), new StringDeserializer(), valueDeserializer);
        var factory = new ConcurrentKafkaListenerContainerFactory<String, BetPlacedMessage>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(betErrorHandler);
        return factory;
    }

    /**
     * Transient failures are retried a few times; a bet that can never be processed
     * (malformed payload, invalid data, unknown jackpot) goes straight to the dead-letter topic.
     */
    @Bean
    DefaultErrorHandler betErrorHandler(DeadLetterPublishingRecoverer deadLetterRecoverer) {
        var handler = new DefaultErrorHandler(deadLetterRecoverer, new FixedBackOff(RETRY_INTERVAL_MS, RETRY_ATTEMPTS));
        handler.addNotRetryableExceptions(JackpotNotFoundException.class, IllegalArgumentException.class);
        return handler;
    }

    /**
     * Failed records are re-serialized as JSON; records whose payload could not be
     * deserialized are forwarded as the original bytes.
     */
    @Bean
    DeadLetterPublishingRecoverer deadLetterRecoverer(ProducerFactory<?, ?> bootProducerFactory, KafkaTopics topics) {
        Map<Class<?>, KafkaOperations<?, ?>> templates = Map.of(
            byte[].class, producer(bootProducerFactory, ByteArraySerializer.class),
            Object.class, producer(bootProducerFactory, JacksonJsonSerializer.class));
        return new DeadLetterPublishingRecoverer(templates,
            (record, exception) -> new TopicPartition(topics.betsDeadLetter(), -1));
    }

    private static KafkaOperations<Object, Object> producer(ProducerFactory<?, ?> bootProducerFactory, Class<?> valueSerializer) {
        Map<String, Object> config = new HashMap<>(bootProducerFactory.getConfigurationProperties());
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, valueSerializer);
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(config));
    }
}
