package com.autosalone.application.ports.driven;

public interface ForHashingPasswords {

    public String generate(char[] password);

    public boolean verify(char[] password, String hashedPassword);
}