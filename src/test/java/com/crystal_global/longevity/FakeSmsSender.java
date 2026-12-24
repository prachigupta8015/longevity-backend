package com.crystal_global.longevity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.test.context.TestComponent;

import com.crystal_global.longevity.sms.SmsSender;

/** Keeps the last SMS per number, so tests can read the code. */
@TestComponent
public class FakeSmsSender implements SmsSender {

    private final Map<String, String> lastText = new ConcurrentHashMap<>();

    @Override
    public void send(String mobileNumber, String text) {
        lastText.put(mobileNumber, text);
    }

    public String lastText(String mobileNumber) {
        return lastText.get(mobileNumber);
    }

    public String lastCode(String mobileNumber) {
        return lastText(mobileNumber).replaceAll(".*?(\\d{6}).*", "$1");
    }
}
