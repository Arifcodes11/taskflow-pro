package com.taskflow.rules;
import java.util.Locale; import java.util.regex.Pattern;
/** Tenant (workspace) slug validation + generation. */
public final class TenantSlug {
    private static final Pattern VALID=Pattern.compile("^[a-z0-9][a-z0-9-]{1,48}[a-z0-9]$");
    private TenantSlug(){}
    public static String slugify(String name){
        if(name==null) return "workspace";
        String s=name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-+|-+$","");
        if(s.length()<3) s=(s+"-ws").replaceAll("^-+","");
        if(s.length()>50) s=s.substring(0,50).replaceAll("-+$","");
        return s;
    }
    public static boolean isValid(String slug){ return slug!=null && VALID.matcher(slug).matches(); }
}
