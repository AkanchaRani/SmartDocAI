package com.akancha.smartdocai.growthworker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class LocalModelPlannerTests {
    final ObjectMapper json = new ObjectMapper();

    @Test
    void acceptsOnlyAllowedToolsAndReferences() throws Exception {
        var planner = new LocalModelPlanner(json,"ollama","fixture",11434);
        assertThat(planner.validate("{\"tool\":\"STOP\",\"option\":0}",2).tool()).isEqualTo("STOP");
        for(String bad : new String[]{"{}", "null", "not JSON", "{\"tool\":\"SEND\",\"option\":1}",
                "{\"tool\":\"STOP\",\"option\":0,\"price\":1}", "{\"tool\":\"PREPARE_FOLLOWUP\",\"option\":3}",
                "{\"tool\":\"STOP\",\"option\":1}", "{\"tool\":\"STOP\",\"option\":0} {}",
                "{\"tool\":\"SEND\",\"tool\":\"STOP\",\"option\":0}"}) {
            assertThatThrownBy(()->planner.validate(bad,2)).isInstanceOf(Exception.class);
        }
    }

    @Test
    void bothLocalProtocolsUseStructuredOutputAndClassifyRateLimits() throws Exception {
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        var choice="{\"tool\":\"PREPARE_FOLLOWUP\",\"option\":1}";
        server.createContext("/",exchange->{
            var input=json.readTree(exchange.getRequestBody());
            boolean ollama=exchange.getRequestURI().getPath().equals("/api/chat");
            boolean limited=input.path("model").asText().equals("limited");
            boolean structured=ollama ? input.has("format") : input.has("response_format");
            var message=Map.of("content",choice);
            var body=json.writeValueAsBytes(ollama ? Map.of("message",message)
                    : Map.of("choices",java.util.List.of(Map.of("message",message))));
            exchange.sendResponseHeaders(limited ? 429 : structured ? 200 : 400,body.length);
            try(var output=exchange.getResponseBody()){output.write(body);}
        });
        server.start();
        try {
            for(String backend: new String[]{"ollama","llamacpp"}) {
                var planner=new LocalModelPlanner(json,backend,"fixture",server.getAddress().getPort());
                assertThat(planner.plan("synthetic evidence",1).option()).isEqualTo(1);
            }
            var limited=new LocalModelPlanner(json,"ollama","limited",server.getAddress().getPort());
            assertThatThrownBy(()->limited.plan("{}",1)).isInstanceOf(WorkerPlanner.Failure.class).hasMessage("RATE_LIMIT");
        } finally {server.stop(0);}
    }
}
