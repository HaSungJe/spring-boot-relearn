package com.relearn.common.entities;

import java.lang.reflect.Member;
import java.util.EnumSet;
import java.util.UUID;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import org.hibernate.generator.EventTypeSets;
import org.hibernate.generator.GeneratorCreationContext;

/** {@link Uuid32} 의 생성기 — UUID v4 에서 '-' 를 뺀 32자 소문자 hex */
public class Uuid32Generator implements BeforeExecutionGenerator {

    /** Hibernate 가 {@link Uuid32} 가 붙은 필드마다 만든다 */
    public Uuid32Generator(Uuid32 config, Member member, GeneratorCreationContext context) {
    }

    /** 새 PK */
    @Override
    public Object generate(SharedSessionContractImplementor session, Object owner, Object currentValue,
            EventType eventType) {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** INSERT 때 한 번만 만든다 */
    @Override
    public EnumSet<EventType> getEventTypes() {
        return EventTypeSets.INSERT_ONLY;
    }
}
