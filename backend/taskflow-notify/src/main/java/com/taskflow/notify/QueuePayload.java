package com.taskflow.notify;
/** JSON payload for queue/webhook delivery (hand-rolled escaping, no dependencies). */
public final class QueuePayload {
    private final String type, recipient, subject, body;
    public QueuePayload(String type, EmailMessage m){ this.type=type; recipient=m.to(); subject=m.subject(); body=m.body(); }
    public String toJson(){ return "{\"type\":\""+esc(type)+"\",\"to\":\""+esc(recipient)+"\",\"subject\":\""+esc(subject)+"\",\"body\":\""+esc(body)+"\"}"; }
    static String esc(String s){ return s==null?"":s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r",""); }
}
