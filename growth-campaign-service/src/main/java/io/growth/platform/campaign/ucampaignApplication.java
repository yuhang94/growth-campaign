package io.growth.platform.campaign;

import io.growth.platform.campaign.client.FrequencyControlClient;
import io.growth.platform.campaign.client.ProfileSegmentClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableFeignClients(basePackageClasses = {ProfileSegmentClient.class, FrequencyControlClient.class})
public class ucampaignApplication {

    public static void main(String[] args) {
        SpringApplication.run(ucampaignApplication.class, args);
    }
}
