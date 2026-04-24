package com.example.ecommerce.infra;

import java.util.List;
import java.util.Map;
import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Duration;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ec2.Port;
import software.amazon.awscdk.services.ec2.Peer;
import software.amazon.awscdk.services.ec2.SecurityGroup;
import software.amazon.awscdk.services.ec2.SubnetSelection;
import software.amazon.awscdk.services.ec2.SubnetType;
import software.amazon.awscdk.services.ec2.Vpc;
import software.amazon.awscdk.services.ecr.Repository;
import software.amazon.awscdk.services.ecs.AwsLogDriverProps;
import software.amazon.awscdk.services.ecs.CloudMapOptions;
import software.amazon.awscdk.services.ecs.ContainerDefinitionOptions;
import software.amazon.awscdk.services.ecs.ContainerImage;
import software.amazon.awscdk.services.ecs.FargateService;
import software.amazon.awscdk.services.ecs.FargateTaskDefinition;
import software.amazon.awscdk.services.ecs.LogDriver;
import software.amazon.awscdk.services.ecs.LoadBalancerTargetOptions;
import software.amazon.awscdk.services.ecs.PortMapping;
import software.amazon.awscdk.services.ecs.Protocol;
import software.amazon.awscdk.services.elasticloadbalancingv2.ApplicationLoadBalancer;
import software.amazon.awscdk.services.elasticloadbalancingv2.ApplicationProtocol;
import software.amazon.awscdk.services.elasticloadbalancingv2.HealthCheck;
import software.amazon.awscdk.services.logs.LogGroup;
import software.amazon.awscdk.services.logs.RetentionDays;
import software.amazon.awscdk.services.servicediscovery.PrivateDnsNamespace;
import software.constructs.Construct;

public class EcommercePlatformStack extends Stack {

    public EcommercePlatformStack(final Construct scope, final String id, final StackProps props) {
        super(scope, id, props);

        var imageTag = readContext("containerImageTag", "latest");
        var repositoryPrefix = readContext("containerRepositoryPrefix", "ecommerce-platform");

        var vpc = Vpc.Builder.create(this, "PlatformVpc")
                .maxAzs(2)
                .natGateways(1)
                .build();

        var albSecurityGroup = SecurityGroup.Builder.create(this, "AlbSecurityGroup")
                .vpc(vpc)
                .allowAllOutbound(true)
                .build();
        albSecurityGroup.addIngressRule(Peer.anyIpv4(), Port.tcp(80), "Allow public HTTP");

        var serviceSecurityGroup = SecurityGroup.Builder.create(this, "ServiceSecurityGroup")
                .vpc(vpc)
                .allowAllOutbound(true)
                .build();
        serviceSecurityGroup.addIngressRule(albSecurityGroup, Port.tcp(8080), "Allow ingress from ALB");
        serviceSecurityGroup.addIngressRule(serviceSecurityGroup, Port.tcp(8080), "Allow east-west service traffic");

        var namespace = PrivateDnsNamespace.Builder.create(this, "ServiceNamespace")
                .name("ecommerce.local")
                .vpc(vpc)
                .build();

        var cluster = software.amazon.awscdk.services.ecs.Cluster.Builder.create(this, "PlatformCluster")
                .vpc(vpc)
                .build();

        var alb = ApplicationLoadBalancer.Builder.create(this, "GatewayAlb")
                .vpc(vpc)
                .securityGroup(albSecurityGroup)
                .internetFacing(true)
                .build();

        var listener = alb.addListener("GatewayHttpListener",
                software.amazon.awscdk.services.elasticloadbalancingv2.BaseApplicationListenerProps.builder()
                        .port(80)
                        .protocol(ApplicationProtocol.HTTP)
                        .open(true)
                        .build());

        var services = List.of(
                new ServiceDefinition("auth-service", false),
                new ServiceDefinition("product-service", false),
                new ServiceDefinition("buy-service", false),
                new ServiceDefinition("payment-service", false),
                new ServiceDefinition("order-mgmt-service", false),
                new ServiceDefinition("inventory-mgmt-service", false),
                new ServiceDefinition("cart-service", false),
                new ServiceDefinition("user-profile-service", false),
                new ServiceDefinition("notification-service", false),
                new ServiceDefinition("api-gateway-service", true));

        for (var definition : services) {
            var service = createService(cluster, namespace, serviceSecurityGroup, repositoryPrefix, imageTag, definition);
            if (definition.publicEntryPoint()) {
                listener.addTargets("Target" + identifier(definition.serviceName()),
                        software.amazon.awscdk.services.elasticloadbalancingv2.AddApplicationTargetsProps.builder()
                                .port(8080)
                                .targets(List.of(service.loadBalancerTarget(
                                        LoadBalancerTargetOptions.builder()
                                                .containerName(definition.serviceName())
                                                .containerPort(8080)
                                                .build())))
                                .healthCheck(HealthCheck.builder()
                                        .path("/actuator/health")
                                        .healthyHttpCodes("200")
                                        .interval(Duration.seconds(30))
                                        .build())
                                .build());
            }
        }

        CfnOutput.Builder.create(this, "GatewayUrl")
                .value("http://" + alb.getLoadBalancerDnsName())
                .build();
    }

    private FargateService createService(
            software.amazon.awscdk.services.ecs.Cluster cluster,
            PrivateDnsNamespace namespace,
            SecurityGroup serviceSecurityGroup,
            String repositoryPrefix,
            String imageTag,
            ServiceDefinition definition) {

        var taskDefinition = FargateTaskDefinition.Builder.create(this, identifier(definition.serviceName()) + "TaskDefinition")
                .cpu(512)
                .memoryLimitMiB(1024)
                .build();

        var repository = Repository.fromRepositoryName(
                this,
                identifier(definition.serviceName()) + "Repository",
                repositoryPrefix + "/" + definition.serviceName());

        var logGroup = LogGroup.Builder.create(this, identifier(definition.serviceName()) + "LogGroup")
                .retention(RetentionDays.ONE_WEEK)
                .build();

        var container = taskDefinition.addContainer(definition.serviceName(),
                ContainerDefinitionOptions.builder()
                        .image(ContainerImage.fromEcrRepository(repository, imageTag))
                        .logging(LogDriver.awsLogs(AwsLogDriverProps.builder()
                                .streamPrefix(definition.serviceName())
                                .logGroup(logGroup)
                                .build()))
                        .environment(Map.of(
                                "SPRING_PROFILES_ACTIVE", "aws",
                                "SERVICE_NAMESPACE", "ecommerce.local"))
                        .build());
        container.addPortMappings(PortMapping.builder()
                .containerPort(8080)
                .protocol(Protocol.TCP)
                .build());

        return FargateService.Builder.create(this, identifier(definition.serviceName()) + "Service")
                .cluster(cluster)
                .taskDefinition(taskDefinition)
                .desiredCount(definition.publicEntryPoint() ? 2 : 1)
                .securityGroups(List.of(serviceSecurityGroup))
                .assignPublicIp(false)
                .cloudMapOptions(CloudMapOptions.builder()
                        .name(definition.serviceName())
                        .cloudMapNamespace(namespace)
                        .build())
                .vpcSubnets(SubnetSelection.builder()
                        .subnetType(SubnetType.PRIVATE_WITH_EGRESS)
                        .build())
                .build();
    }

    private String readContext(String key, String defaultValue) {
        var context = getNode().tryGetContext(key);
        return context == null ? defaultValue : context.toString();
    }

    private String identifier(String value) {
        return value.replace("-", "");
    }

    record ServiceDefinition(String serviceName, boolean publicEntryPoint) {
    }
}
