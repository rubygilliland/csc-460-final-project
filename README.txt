# csc-460-final-project
Group Members:
Ruby Gilliand, Zsavanni Ware, Aiden Miller, Bryan Bielawa
Date: 12/08/2026

---------------------------------------

Work load distribution:
Ruby: JDBC code, queries 1-4 SQL and Java, DML operations 3-6 SQL and Java, program styling and documentation, conceptual database design.
Zsavanni: JDBC code, DML operations 1-2 and 7-9.
Bryan: Normalization analysis, query four creation/ description, readme, and DML operation 10.
Aidin: Logical database design, physical database design, prepopulated Plan, Station, Charger, and Technician tables with data.

---------------------------------------



Notes on Environment Setup:
   The Oracle JDBC driver can be found at:
     /usr/lib/oracle/19.8/client64/lib/ojdbc8.jar
   on the lectura system in the UofA CS dept.

   To compile and execute this program on lectura:

     1. Add the Oracle JDBC driver to your CLASSPATH environment variable:

          export CLASSPATH=/usr/lib/oracle/19.8/client64/lib/ojdbc8.jar:${CLASSPATH}

        (or supply the -cp flag directly when running javac and java).

     2. Compile all Java source files:

          javac *.java

     3. Finally, run the program:

          java Prog4_460
          or
          java Prog4_460 <oracle username> <oracle password>