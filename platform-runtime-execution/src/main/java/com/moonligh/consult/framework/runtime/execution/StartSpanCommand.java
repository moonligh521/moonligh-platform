package com.moonligh.consult.framework.runtime.execution;

public record StartSpanCommand(String stageCode, String parentSpanId) {}
