TalkNest - Java Swing P2P Messenger (no database, file handling only)

RUN IN NETBEANS
1. File > New Project > Java with Ant > Java Application. Name: TalkNest.
   UNTICK "Create Main Class".
2. Copy all .java files from the src folder into the project's  Source Packages > <default package>
   (the project's src folder). Do not put them in a sub-package.
3. Press F6 (Run Project). Main class: Main.

RUN FROM A TERMINAL
   cd src
   javac *.java
   java Main

DEMO (two people)
- One laptop: run the app twice (NetBeans: Run, then run again from a terminal "java Main" in the same folder).
- Two laptops: connect both to the same Wi-Fi / mobile hotspot (no internet needed).
1. Both create an account and log in.
2. Add Friend -> type the other username -> Find User -> Send Request.
3. The other person opens Requests -> Accept. Both now see each other in Chats.
4. Chat in real time. History is kept in the TalkNestData folder (created next to the app).

If users cannot find each other: use a mobile hotspot or allow Java through the Windows Firewall (Private networks).
