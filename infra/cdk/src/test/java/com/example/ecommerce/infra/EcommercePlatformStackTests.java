package com.example.ecommerce.infra;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.assertions.Template;

import static org.assertj.core.api.Assertions.assertThat;

class EcommercePlatformStackTests {

    @Test
    void createsExpectedNumberOfServices() {
        var app = new App();
        var stack = new EcommercePlatformStack(app, "TestStack", StackProps.builder().build());
        var template = Template.fromStack(stack);

        var resources = template.findResources("AWS::ECS::Service");
        assertThat(resources).hasSize(10);
    }
}
