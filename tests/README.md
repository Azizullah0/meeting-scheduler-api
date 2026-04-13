# Meeting Scheduler API

I have implemented a simple RESTful **Meeting Scheduler API** that allows users to create meetings, add time slots, collect availability votes, and view aggregated voting results.

---

## Workflow

- Create a meeting  
- Add time slots to a meeting  
- Submit availability votes from multiple users  
- Aggregate and return voting summary  
- List all meetings  
- Remove all time slots from a meeting  


---

## How to Run

```bash
cd server
mvn clean spring-boot:run -Dspring-boot.run.arguments=--server.port=9090

## Server is will accessable in:
http://localhost:9090


1. Creating meeting

curl -X POST http://localhost:9090/meetings \
  -H "Content-Type: application/json" \
  -d '{"title": "Team Meeting"}'
2. add time slot
 
 curl -X POST http://localhost:9090/meetings/af204778-eafc-40a9-8081-4f12967772ea/slots \
  -H "Content-Type: application/json" \
  -d '{"startTime":"2025-01-10T10:00:00Z","endTime":"2025-01-10T11:00:00Z"}'
3. submit votes (multiple use can vote)

curl -X POST http://localhost:9090/meetings/af204778-eafc-40a9-8081-4f12967772ea/votes \
  -H "Content-Type: application/json" \
  -d '[{"slotId":"e057d493-b424-4c56-afee-7c9ea96b4e29","user":"Alice","availability":"true"}]'
4. get vote summary

curl -X GET http://localhost:9090/meetings/af204778-eafc-40a9-8081-4f12967772ea/summary

5. List all meeting 
curl -X GET http://localhost:9090/meetings

6. remove all slots
curl -X DELETE http://localhost:9090/meetings/af204778-eafc-40a9-8081-4f12967772ea/slots


Note: The 204 content error shows the at server successfully executed the delete request and had nothing to display.
