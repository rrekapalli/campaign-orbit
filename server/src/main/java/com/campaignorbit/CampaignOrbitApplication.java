package com.campaignorbit;

import com.campaignorbit.campaign.Channel;
import com.campaignorbit.campaign.ChannelRepository;
import com.campaignorbit.identity.AppUser;
import com.campaignorbit.identity.AppUserRepository;
import com.campaignorbit.identity.Role;
import com.campaignorbit.org.Company;
import com.campaignorbit.org.CompanyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootApplication
public class CampaignOrbitApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampaignOrbitApplication.class, args);
    }

    @Bean
    ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    @Bean
    ApplicationRunner seed(
            CompanyRepository companies,
            ChannelRepository channels,
            AppUserRepository users,
            PasswordEncoder passwords,
            @Value("${campaign.company-name}") String companyName,
            @Value("${campaign.time-zone}") String timeZone,
            @Value("${campaign.currency}") String currency,
            @Value("${campaign.admin-email}") String adminEmail,
            @Value("${campaign.admin-password}") String adminPassword,
            @Value("${campaign.admin-name}") String adminName) {
        return args -> {
            if (companies.count() == 0) {
                Company company = new Company();
                company.setName(companyName);
                company.setTimeZone(timeZone);
                company.setCurrencyCode(currency);
                company.setCampaignsRequireApproval(false);
                company.setDefaultFormHeading("Thank you");
                companies.save(company);
            }
            if (channels.count() == 0) {
                for (String name : new String[]{"Website", "WhatsApp", "Phone", "Field visit", "Event", "Email", "Social", "Partner", "Other"}) {
                    Channel channel = new Channel();
                    channel.setName(name);
                    channel.setRetired(false);
                    channels.save(channel);
                }
            }
            if (users.count() == 0 && adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank()) {
                AppUser admin = new AppUser();
                admin.setName(adminName);
                admin.setEmail(adminEmail.trim().toLowerCase());
                admin.setRole(Role.ADMIN);
                admin.setStatus("ACTIVE");
                admin.setPasswordHash(passwords.encode(adminPassword));
                admin.setMustChangePassword(false);
                users.save(admin);
            }
        };
    }
}
