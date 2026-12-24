package com.crystal_global.longevity.sms;

/** Sends one SMS. The real provider (Unifonic, Twilio...) will be another class that implements this. */
public interface SmsSender {

    void send(String mobileNumber, String text);
}
