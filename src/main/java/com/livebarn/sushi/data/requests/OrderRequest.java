package com.livebarn.sushi.data.requests;

public class OrderRequest {
    public OrderRequest() {}

    private String sushi_name;

    public OrderRequest(String sushi_name) {
        this.sushi_name = sushi_name;
    }

    public String getSushi_name() {
        return sushi_name;
    }

    public void setSushi_name(String sushi_name) {
        this.sushi_name = sushi_name;
    }
}
