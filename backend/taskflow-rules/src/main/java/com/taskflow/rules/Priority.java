package com.taskflow.rules;
public enum Priority { LOW, MEDIUM, HIGH, URGENT;
    public int weight(){ return (ordinal()+1)*10; }
    public static Priority parse(String s){ return s==null?MEDIUM:valueOf(s.trim().toUpperCase()); }
}
