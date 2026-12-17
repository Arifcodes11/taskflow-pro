package com.taskflow.notify;
import java.util.Objects;
/** Immutable email message built by the app and queued in the transactional outbox. Java 11. */
public final class EmailMessage {
    private final String to, subject, body;
    private EmailMessage(Builder b){ to=Objects.requireNonNull(b.to); subject=Objects.requireNonNull(b.subject); body=b.body==null?"":b.body; }
    public String to(){return to;} public String subject(){return subject;} public String body(){return body;}
    public static Builder builder(){return new Builder();}
    public static final class Builder{ private String to,subject,body;
        public Builder to(String v){to=v;return this;} public Builder subject(String v){subject=v;return this;} public Builder body(String v){body=v;return this;}
        public EmailMessage build(){return new EmailMessage(this);} }
}
