package com.moonligh.consult.framework.model;

/**
 * 一次模型调用的供应商。密钥只放在这里，不写入日志。
 *
 * @param model 模型名
 * @param baseUrl OpenAI 兼容接口根地址，不含 /chat/completions
 * @param apiKey 该供应商的密钥
 */
public record ModelEndpoint(String model, String baseUrl, String apiKey) {
}
