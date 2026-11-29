Dungeon Master's Codex  (D&D Campaign Manager)  -  Java Swing, no login

1. Run schema.sql in MySQL.
2. Put your MySQL password in DBConnection.java.
3. Compile and run (needs the MySQL Connector/J jar):
     javac -d out *.java
     java -cp "out:mysql-connector-j.jar" Main        (use ";" instead of ":" on Windows)

Screens
  Hall  ->  Campaigns | Characters | Items | Rules
  Each realm: Records tab (search, view, add, update, delete) + Report tab (time dimension picker).
  Campaigns also has a Party Roster tab (Character_Campaign).

Reports: the UI is done. The queries go in ReportService.java (Period.start()/end() give the date range).
