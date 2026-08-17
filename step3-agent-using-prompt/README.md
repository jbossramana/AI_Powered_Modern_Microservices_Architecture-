Should route to TOOL, then call `getAccountBalance`: 

curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F" 

Should route to TOOL, then call `getTransactionHistory`: 

curl "http://localhost:8080/savings/ask?question=Show+transaction+history+for+SAV-1002"

Should route to DIRECT — no tool ever offered: 

curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F" 