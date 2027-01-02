package com.autosalone.application.ports.driven;

public interface ForSendingEmails {

    public void sendRegistrationInvite(String toEmail, String token);

    public void sendPasswordReset(String toEmail, String token);
}