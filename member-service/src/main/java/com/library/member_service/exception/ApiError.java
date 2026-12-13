package com.library.member_service.exception;

import java.time.Instant;
import java.util.Map;

/** Same error shape in every service: {timestamp, status, message, errors, path}. */
public record ApiError(Instant timestamp, int status, String message, Map<String, String> errors, String path) {
}
