package com.hcl;

import com.hcl.SingleResposibility.SavesUser;
import com.hcl.SingleResposibility.SendEmail;
import com.hcl.SingleResposibility.UserService;
import com.hcl.SingleResposibility.Validation;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
@SpringBootApplication
public class Main {
    static void main(String[] args) {
        ApplicationContext context = SpringApplication.run(Main.class, args);
        UserService service = context.getBean(UserService.class);
        service.saveUser();
        service.sendEmail();
        service.validate();
        service.getList();
    }
}
