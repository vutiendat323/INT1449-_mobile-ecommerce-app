package com.example.app.Domain.Model;

public class Language {
    private final String code;
    private final String name;
    private final String nativeName;
    private final String flagEmoji;

    public Language(String code, String name, String nativeName, String flagEmoji) {
        this.code = code;
        this.name = name;
        this.nativeName = nativeName;
        this.flagEmoji = flagEmoji;
    }

    public String getCode()       { return code; }
    public String getName()       { return name; }
    public String getNativeName() { return nativeName; }
    public String getFlagEmoji()  { return flagEmoji; }
}
