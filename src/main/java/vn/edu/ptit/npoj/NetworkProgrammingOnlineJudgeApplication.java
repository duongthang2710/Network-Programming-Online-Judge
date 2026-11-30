package vn.edu.ptit.npoj;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NetworkProgrammingOnlineJudgeApplication {

    public static void main(String[] args) {
        SpringApplication.run(NetworkProgrammingOnlineJudgeApplication.class, args);
    }
}

