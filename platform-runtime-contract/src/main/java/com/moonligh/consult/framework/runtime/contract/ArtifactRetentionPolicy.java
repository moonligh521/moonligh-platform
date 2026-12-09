package com.moonligh.consult.framework.runtime.contract;

import java.time.Duration;

public record ArtifactRetentionPolicy(String classification, Duration retainFor, Audience audience) {}
