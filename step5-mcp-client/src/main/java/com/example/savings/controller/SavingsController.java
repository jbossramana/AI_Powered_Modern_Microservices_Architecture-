package com.example.savings.controller;

import com.example.savings.service.AgentService;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
// NOTE: CallToolRequest/CallToolResult may be top-level classes in
// io.modelcontextprotocol.spec instead of nested under McpSchema, depending on
// your exact MCP Java SDK version pulled in transitively by spring-ai-bom.
// If this import fails, check your IDE's auto-import suggestions.
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/savings")
public class SavingsController {

    private final McpSyncClient serverClient;
    private final AgentService agentService;

    public SavingsController(List<McpSyncClient> mcpSyncClients, AgentService agentService) {
        // Only one connection is configured (application.yml's "savings-server"),
        // so the first (and only) client in the list is the one we want.
        this.serverClient = mcpSyncClients.get(0);
        this.agentService = agentService;
    }

    /**
     * Lists every tool discovered from step5-mcp-server — should show
     * get_account_balance, get_transaction_history, search_knowledge_base.
     *
     * curl http://localhost:8082/savings/tools
     */
    @GetMapping("/tools")
    public Object listTools() {
        return serverClient.listTools();
    }

    /**
     * Calls the remote get_account_balance tool directly, by name — no LLM,
     * no routing. Useful for confirming the MCP connection itself works.
     *
     * curl http://localhost:8082/savings/balance/SAV-1001
     */
    @GetMapping("/balance/{accountId}")
    public Object balance(@PathVariable String accountId) {
    	CallToolResult result = serverClient.callTool(
    		    CallToolRequest.builder("get_account_balance")
    		            .arguments(Map.of("accountId", accountId))
    		            .build()
    		);
    	
        return result.content();
    }

    /**
     * The main event: same three-way agent routing as Step 4, now calling
     * remote MCP tools instead of local Spring beans.
     *
     * curl "http://localhost:8082/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
     * curl "http://localhost:8082/savings/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"
     * curl "http://localhost:8082/savings/ask?question=What+is+a+savings+account%3F"
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {
        String answer = agentService.ask(question);
        return Map.of("question", question, "answer", answer);
    }
}
