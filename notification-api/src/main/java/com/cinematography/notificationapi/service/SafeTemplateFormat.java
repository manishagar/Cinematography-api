package com.cinematography.notificationapi.service;
import org.springframework.web.util.HtmlUtils;
public final class SafeTemplateFormat {
 private SafeTemplateFormat() {}
 private static final String[][] TOKENS={{"\\*\\*([^*\\r\\n]+)\\*\\*","strong"},{"__([^_\\r\\n]+)__","u"},{"(?<!\\*)\\*([^*\\r\\n]+)\\*(?!\\*)","em"}};
 public static String html(String source,String original){
  String text=HtmlUtils.htmlEscape(source);
  for(var token:TOKENS) text=text.replaceAll(token[0],"<"+token[1]+">$1</"+token[1]+">");
  return "<html><body>"+text.replace("{{originalBody}}",HtmlUtils.htmlEscape(original)).replace("\n","<br>")+"</body></html>";
 }
 public static String plain(String source,String original){
  for(var token:TOKENS) source=source.replaceAll(token[0],"$1");
  return source.replace("{{originalBody}}",original);
 }
}
