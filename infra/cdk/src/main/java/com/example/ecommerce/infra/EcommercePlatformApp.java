package com.example.ecommerce.infra;

import software.amazon.awscdk.App;
import software.amazon.awscdk.Environment;
import software.amazon.awscdk.StackProps;

public final class EcommercePlatformApp {

    private EcommercePlatformApp() {
    }

    public static void main(String[] args) {
        var app = new App();
        var account = contextValue(app, "awsAccount", System.getenv("CDK_DEFAULT_ACCOUNT"));
        var region = contextValue(app, "awsRegion", System.getenv("CDK_DEFAULT_REGION"));

        new EcommercePlatformStack(
                app,
                "EcommercePlatformStack",
                StackProps.builder()
                        .env(Environment.builder().account(account).region(region).build())
                        .build());

        app.synth();
    }

    private static String contextValue(App app, String key, String defaultValue) {
        var context = app.getNode().tryGetContext(key);
        return context == null ? defaultValue : context.toString();
    }
}
