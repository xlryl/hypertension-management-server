package com.company.hypertension.common;

public class PacketEnvelope {

    private boolean encrypted;
    private String alg;
    private String nonce;
    private String ciphertext;
    private String tag;
    private Long timestamp;
    private String keyEncrypted;

    public boolean isEncrypted() {
        return encrypted;
    }

    public void setEncrypted(boolean encrypted) {
        this.encrypted = encrypted;
    }

    public String getAlg() {
        return alg;
    }

    public void setAlg(String alg) {
        this.alg = alg;
    }

    public String getNonce() {
        return nonce;
    }

    public void setNonce(String nonce) {
        this.nonce = nonce;
    }

    public String getCiphertext() {
        return ciphertext;
    }

    public void setCiphertext(String ciphertext) {
        this.ciphertext = ciphertext;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    public String getKeyEncrypted() {
        return keyEncrypted;
    }

    public void setKeyEncrypted(String keyEncrypted) {
        this.keyEncrypted = keyEncrypted;
    }
}
