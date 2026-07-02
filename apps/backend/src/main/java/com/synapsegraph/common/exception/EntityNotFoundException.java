package com.synapsegraph.common.exception;

public class EntityNotFoundException extends BusinessException {

    public EntityNotFoundException(String entityName, Object identifier) {
        super(ErrorCode.ENTITY_NOT_FOUND, entityName + " not found with identifier: " + identifier);
    }

    public EntityNotFoundException(String entityName, Object identifier, Throwable cause) {
        super(ErrorCode.ENTITY_NOT_FOUND, entityName + " not found with identifier: " + identifier, cause);
    }
}
