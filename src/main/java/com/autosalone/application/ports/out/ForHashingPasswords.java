package com.autosalone.application.ports.out;

public interface ForHashingPasswords {

    public String generate(char[] password);

    public boolean verify(char[] password, String hashedPassword);
}