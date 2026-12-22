package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor public class TrustedDeviceMaintenance {
 private final TrustedDeviceService devices;
 @Scheduled(fixedDelayString="${app.trusted-devices.cleanup-delay-ms:300000}") public void cleanup(){devices.expire();}
}
