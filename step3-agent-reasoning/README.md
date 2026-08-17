1. Direct question (no tools needed)

The planner should decide needsTools=false.

curl "http://localhost:8080/savings/ask?question=What%20is%20a%20savings%20account"

Expected flow:

Planner
  |
  DIRECT
  |
Answer LLM

2. Get account balance

The planner should select:

getAccountBalance

Command:

curl "http://localhost:8080/savings/ask?question=What%20is%20the%20balance%20of%20SAV-1001"

Expected reasoning:

Goal:
Find current account balance

Tools:
[getAccountBalance]

Expected response:

{
  "question": "What is the balance of SAV-1001",
  "answer": "Account SAV-1001 has a balance of $15000.75"
}

3. Get account type
curl "http://localhost:8080/savings/ask?question=What%20type%20of%20account%20is%20SAV-1002"

Expected plan:

{
  "needsTools": true,
  "tools": [
    "getAccountType"
  ],
  "goal": "Find account type"
}

4. Get transaction history
curl "http://localhost:8080/savings/ask?question=Show%20transactions%20for%20SAV-1001"

Expected plan:

{
  "needsTools": true,
  "tools": [
    "getTransactionHistory"
  ],
  "goal": "Retrieve transaction history"
}

5. Multi-tool reasoning example

This is the important agent test:

curl "http://localhost:8080/savings/ask?question=Why%20did%20my%20balance%20change%20for%20SAV-1001"

Expected planner decision:

{
  "needsTools": true,
  "tools": [
    "getAccountBalance",
    "getTransactionHistory"
  ],
  "goal": "Explain balance change"
}

Execution:

Planner
 |
 +--> getAccountBalance(SAV-1001)
 |
 +--> getTransactionHistory(SAV-1001)
 |
 v
Final Answer LLM

6. Unknown account test
curl "http://localhost:8080/savings/ask?question=Show%20balance%20of%20SAV-9999"

Expected:

Account not found