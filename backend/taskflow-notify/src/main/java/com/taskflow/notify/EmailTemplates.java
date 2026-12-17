package com.taskflow.notify;
/** Plain-text templates for the three notification kinds TaskFlow sends. */
public final class EmailTemplates {
    private EmailTemplates(){}
    public static EmailMessage invite(String to,String workspace,String role,String token){
        return EmailMessage.builder().to(to).subject("You are invited to "+workspace+" on TaskFlow Pro")
          .body("Hi,\n\nYou have been invited to join the workspace \""+workspace+"\" as "+role+".\n"
               +"Accept the invite with this token (valid 7 days): "+token+"\n\n— TaskFlow Pro").build(); }
    public static EmailMessage assigned(String to,String issueTitle,String workspace){
        return EmailMessage.builder().to(to).subject("Assigned to you: "+issueTitle)
          .body("Hi,\n\nYou were assigned \""+issueTitle+"\" in "+workspace+".\n\n— TaskFlow Pro").build(); }
    public static EmailMessage comment(String to,String issueTitle,String author){
        return EmailMessage.builder().to(to).subject("New comment on "+issueTitle)
          .body(author+" commented on \""+issueTitle+"\". Open TaskFlow Pro to reply.\n\n— TaskFlow Pro").build(); }
}
