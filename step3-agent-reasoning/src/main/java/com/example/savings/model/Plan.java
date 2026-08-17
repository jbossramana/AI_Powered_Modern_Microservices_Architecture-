package com.example.savings.model;

import java.util.List;


public class Plan {


    private boolean needsTools;

    private List<String> tools;

    private String goal;



    public boolean isNeedsTools() {
        return needsTools;
    }


    public void setNeedsTools(boolean needsTools) {
        this.needsTools = needsTools;
    }


    public List<String> getTools() {
        return tools;
    }


    public void setTools(List<String> tools) {
        this.tools = tools;
    }


    public String getGoal() {
        return goal;
    }


    public void setGoal(String goal) {
        this.goal = goal;
    }
}
