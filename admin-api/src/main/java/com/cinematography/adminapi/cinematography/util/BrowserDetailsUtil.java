package com.cinematography.adminapi.cinematography.util;
import java.util.Locale;
public final class BrowserDetailsUtil {
 private BrowserDetailsUtil(){}
 private static String normalized(String ua){return ua==null?"":ua.toLowerCase(Locale.ROOT);}
 public static String browser(String ua){String s=normalized(ua);
 if(s.contains("edg/")||s.contains("edga/")||s.contains("edgios/")||s.contains("edge/"))return "Microsoft Edge";
 if(s.contains("opr/")||s.contains("opera"))return "Opera";
 if(s.contains("samsungbrowser/"))return "Samsung Internet";
 if(s.contains("firefox/")||s.contains("fxios/"))return "Mozilla Firefox";
 if(s.contains("chrome/")||s.contains("crios/"))return "Google Chrome";
 if(s.contains("safari/"))return "Safari";
 return "Unknown browser";}
 public static String os(String ua){String s=normalized(ua);
 if(s.contains("android"))return "Android";
 if(s.contains("iphone")||s.contains("ipad")||s.contains("ipod"))return "iOS / iPadOS";
 if(s.contains("windows"))return "Windows";
 if(s.contains("cros"))return "ChromeOS";
 if(s.contains("macintosh")||s.contains("mac os"))return "macOS";
 if(s.contains("linux"))return "Linux";
 return "Unknown OS";}
}
