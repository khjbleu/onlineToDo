package com.onlinetodo.common.exception

open class BusinessException(
    val code: String,
    override val message: String
) : RuntimeException(message)

class NotFoundException(
    entity: String,
    id: Any
) : BusinessException("NOT_FOUND", "$entity not found with id: $id")

class DuplicateException(
    field: String,
    value: String
) : BusinessException("DUPLICATE", "$field already exists: $value")

class UnauthorizedException(
    message: String = "Unauthorized"
) : BusinessException("UNAUTHORIZED", message)

class ForbiddenException(
    message: String = "Access denied"
) : BusinessException("FORBIDDEN", message)

class InvalidRequestException(
    message: String
) : BusinessException("INVALID_REQUEST", message)
