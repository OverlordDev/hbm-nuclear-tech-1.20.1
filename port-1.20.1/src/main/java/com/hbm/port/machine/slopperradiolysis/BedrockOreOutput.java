package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.machine.bedrock.BedrockMaterial;

/** Port of {@code ItemBedrockOreNew.BedrockOreOutput}: one material output and its amount. */
public record BedrockOreOutput(BedrockMaterial material, int amount) {

    public static BedrockOreOutput o(BedrockMaterial material, int amount) {
        return new BedrockOreOutput(material, amount);
    }
}
