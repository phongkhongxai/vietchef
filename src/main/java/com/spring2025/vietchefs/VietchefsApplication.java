package com.spring2025.vietchefs;

import com.spring2025.vietchefs.services.chatbot.FaqIndex;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@EnableScheduling
@EnableAsync
@SpringBootApplication
@EnableFeignClients
public class VietchefsApplication {

	public static void main(String[] args) {
		if (args.length == 1 && "--reindex-chatbot".equals(args[0])) {
			FaqIndex.rebuildFromEnvironment();
			return;
		}
		System.setProperty("user.timezone", "Asia/Ho_Chi_Minh");
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
		SpringApplication.run(VietchefsApplication.class, args);
	}

}
