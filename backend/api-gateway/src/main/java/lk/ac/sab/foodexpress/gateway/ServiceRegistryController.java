package lk.ac.sab.foodexpress.gateway;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.ReactiveDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Read-only view of the service registry, used by the "Service Inspector" page of the
 * React client. It lets us show - live, during the demo - which microservices are
 * currently registered in Eureka and which gateway route forwards to each of them.
 *
 * This is service discovery made visible: nothing here knows a port number, the
 * instances are all resolved from Eureka at request time.
 */
@RestController
@RequestMapping("/api/registry")
public class ServiceRegistryController {

    private final ReactiveDiscoveryClient discoveryClient;
    private final RouteDefinitionLocator routeDefinitionLocator;

    public ServiceRegistryController(ReactiveDiscoveryClient discoveryClient,
                                     RouteDefinitionLocator routeDefinitionLocator) {
        this.discoveryClient = discoveryClient;
        this.routeDefinitionLocator = routeDefinitionLocator;
    }

    /** Every service name registered in Eureka, with the instances behind it. */
    @GetMapping("/services")
    public Mono<List<Map<String, Object>>> services() {
        return discoveryClient.getServices()
                .flatMap(this::describeService)
                .collectList();
    }

    private Mono<Map<String, Object>> describeService(String serviceId) {
        return discoveryClient.getInstances(serviceId)
                .map(this::describeInstance)
                .collectList()
                .map(instances -> Map.of(
                        "serviceId", serviceId,
                        "instanceCount", instances.size(),
                        "instances", instances));
    }

    private Map<String, Object> describeInstance(ServiceInstance instance) {
        return Map.of(
                "instanceId", instance.getInstanceId() == null ? instance.getServiceId() : instance.getInstanceId(),
                "host", instance.getHost(),
                "port", instance.getPort(),
                "uri", instance.getUri().toString(),
                "secure", instance.isSecure());
    }

    /** The routing table the gateway is using, so we can show request -> service mapping. */
    @GetMapping("/routes")
    public Flux<Map<String, Object>> routes() {
        return routeDefinitionLocator.getRouteDefinitions().map(this::describeRoute);
    }

    private Map<String, Object> describeRoute(RouteDefinition definition) {
        return Map.of(
                "id", definition.getId(),
                "target", String.valueOf(definition.getUri()),
                "predicates", definition.getPredicates().stream().map(Object::toString).toList(),
                "filters", definition.getFilters().stream().map(Object::toString).toList());
    }

    /** Which routes can be called without a JWT - handy when explaining the security model. */
    @GetMapping("/public-routes")
    public List<Map<String, String>> publicRoutes() {
        return JwtAuthenticationFilter.publicRouteSummary();
    }
}
