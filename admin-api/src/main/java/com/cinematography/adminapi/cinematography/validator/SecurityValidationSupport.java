package com.cinematography.adminapi.cinematography.validator;

import org.springframework.validation.Errors;
import java.net.InetAddress;
import java.net.Inet6Address;
import java.util.UUID;
final class SecurityValidationSupport {
    private SecurityValidationSupport() {}
    static void require(Errors e, String field, boolean ok) {
        if (!ok) e.rejectValue(field, "security.invalid", "Invalid or missing " + field);
    }
    static boolean text(String s, int max) { return s != null && !s.isBlank() && s.length() <= max; }
    static boolean optional(String s, int max) { return s == null || s.length() <= max; }
    static boolean one(String s, String... values) { return s != null && java.util.Arrays.asList(values).contains(s); }
    static boolean positive(Long n) { return n != null && n > 0; }
    static boolean range(Integer n, int min, int max) { return n != null && n >= min && n <= max; }
    static boolean uuid(String s) { try { return s != null && UUID.fromString(s).toString().equalsIgnoreCase(s); } catch (IllegalArgumentException ex) { return false; } }
    static byte[] ip(String s) {
        if (s == null || s.length() > 45) return null;
        if (s.indexOf(':') >= 0) {
            if (!s.matches("[0-9a-fA-F:]+")) return null;
            try { var a = InetAddress.getByName(s); return a instanceof Inet6Address ? a.getAddress() : null; } catch (java.net.UnknownHostException ex) { return null; }
        }
        String[] parts = s.split("\\.", -1);
        if (parts.length != 4) return null;
        byte[] out = new byte[4];
        for (int i=0;i<4;i++) { if (!parts[i].matches("0|[1-9][0-9]{0,2}")) return null; int v=Integer.parseInt(parts[i]); if(v>255)return null; out[i]=(byte)v; }
        return out;
    }
    static boolean network(byte[] a, Integer prefix) {
        if (a == null || !range(prefix,0,a.length*8)) return false;
        for(int i=prefix;i<a.length*8;i++) if ((a[i/8] & (1 << (7-i%8))) != 0) return false;
        return true;
    }
}
