package com.example.naim_bot.utils;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class NewsDraft {
    private String text;
    private byte[] photoData; // Храним как byte[]
    private String buttonText;
    private String buttonUrl;

    public boolean hasButton() {
        return buttonText != null && buttonUrl != null;
    }
}