package com.example.savings.service;


import com.example.savings.model.Plan;
import com.example.savings.tools.AccountTools;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;



@Service
public class AgentService {


    private final ChatClient chatClient;

    private final AccountTools accountTools;


    private final ObjectMapper mapper =
            new ObjectMapper();



    public AgentService(
            ChatClient.Builder builder,
            AccountTools accountTools) {


        this.accountTools =    accountTools;


        this.chatClient =
                builder
                .defaultSystem("""
                    You are a banking assistant.
                    Tool results are always correct.
                    """)
                .build();
    }







    public String ask(String question) {


        Plan plan =   createPlan(question);

        System.out.println(
                "PLAN : "
                +plan.getGoal()
        );


        System.out.println(
                "TOOLS : "
                +plan.getTools()
        );



        if(!plan.isNeedsTools()){


            return chatClient
                    .prompt()
                    .user(question)
                    .call()
                    .content();

        }



        String accountId =   extractAccountId(question);


        String observations =
                executeTools(
                        accountId,
                        plan
                );



        return finalAnswer(
                question,
                plan,
                observations
        );

    }








    private Plan createPlan(
            String question){


        String prompt =
                """
                You are a planning agent.

                Decide what information is needed.

                Available tools:

                getAccountBalance
                getAccountType
                getTransactionHistory


                Return ONLY JSON.

                Example:

                {
                  "needsTools":true,
                  "tools":[
                    "getAccountBalance",
                    "getTransactionHistory"
                  ],
                  "goal":"Explain account balance"
                }


                Question:

                %s
                """
                .formatted(question);



        String response =
                chatClient
                .prompt()
                .user(prompt)
                .call()
                .content();



        try{

            return mapper.readValue(
                    response,
                    Plan.class
            );

        }
        catch(Exception e){


            Plan p =
                    new Plan();

            p.setNeedsTools(false);

            return p;
        }

    }








    private String executeTools(
            String accountId,
            Plan plan){


        StringBuilder result =
                new StringBuilder();




        for(String tool:plan.getTools()){


            switch(tool){


                case "getAccountBalance":

                    result.append(
                      accountTools
                      .getAccountBalance(accountId)
                    );

                    break;



                case "getAccountType":

                    result.append(
                      accountTools
                      .getAccountType(accountId)
                    );

                    break;



                case "getTransactionHistory":

                    result.append(
                      accountTools
                      .getTransactionHistory(accountId)
                    );

                    break;

            }


            result.append("\n\n");

        }



        return result.toString();
    }








    private String finalAnswer(
            String question,
            Plan plan,
            String observations){



        return chatClient
                .prompt()
                .user("""
                    Answer the user.

                    Question:
                    %s


                    Goal:
                    %s


                    Information:

                    %s


                    Give a clear banking answer.
                    """
                    .formatted(
                            question,
                            plan.getGoal(),
                            observations
                    ))
                .call()
                .content();

    }








    private String extractAccountId(
            String question){


        String[] words =
                question.split("\\s+");


        for(String word:words){


            if(word.startsWith("SAV-"))
                return word.replace("?","");

        }


        return "SAV-1001";
    }

}