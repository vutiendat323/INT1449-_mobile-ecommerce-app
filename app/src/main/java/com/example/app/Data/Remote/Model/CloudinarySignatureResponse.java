package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class CloudinarySignatureResponse {
    private String signature;
    private long timestamp;
    @SerializedName("api_key")  private String apiKey;
    @SerializedName("cloud_name") private String cloudName;
    private String folder;
    @SerializedName("upload_url") private String uploadUrl;
    private String eager;

    public String getSignature()  { return signature; }
    public long   getTimestamp()  { return timestamp; }
    public String getApiKey()     { return apiKey; }
    public String getCloudName()  { return cloudName; }
    public String getFolder()     { return folder; }
    public String getUploadUrl()  { return uploadUrl; }
    public String getEager()      { return eager; }
}
