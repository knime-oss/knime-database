
DOCKER COMPOSE

UP all databases:
docker-compose.exe up -d

DOWN all databases:
docker-compose.exe down -v


DOCKER CHEAT SHEET

Stop all Docker containers:
docker stop $(docker ps -a -q)

Remove all "stopped" Docker containers and their volumes:
docker rm -v $(docker ps -a -q)

Remove all Docker containers and their volumes:
docker rm -v -f $(docker ps -a -q)

Remove dangling volumes:
docker volume rm -f $(docker volume ls -f dangling=true -q)

Remove all untagged (dangling) Docker images:
docker rmi $(docker images -q -f dangling=true)

SSH into a running Docker container:
docker exec -it <container name> bash
