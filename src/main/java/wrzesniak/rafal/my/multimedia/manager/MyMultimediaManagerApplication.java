package wrzesniak.rafal.my.multimedia.manager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@EnableAspectJAutoProxy
@SpringBootApplication
public class MyMultimediaManagerApplication {

	static void main(String[] args) {
		SpringApplication.run(MyMultimediaManagerApplication.class, args);
	}

}
