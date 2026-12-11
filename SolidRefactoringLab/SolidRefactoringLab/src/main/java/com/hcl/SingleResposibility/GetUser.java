package com.hcl.SingleResposibility; // Fixed typo in package name

import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class GetUser {
    private final List<String> list;

    public GetUser() {
        this.list = new ArrayList<>(4);
        this.list.add("akash");
        this.list.add("123");
    }

    public List<String> getList() {
        return new ArrayList<>(list);
    }
}