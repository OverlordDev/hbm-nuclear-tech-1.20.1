package com.hbm.port.api.rtty;

/** Exact original {@code RORFunctionException} messages; extends IllegalArgumentException for port callers. */
public class RORFunctionException extends IllegalArgumentException {
    public RORFunctionException(String message) { super(message); }
}
