DOCKER COMPOSER

Databases UP
docker-compose.exe up -d

Databases DOWN
docker-compose.exe down


DOCKER CHEAT SHEET

Stop All Docker Containers
docker stop $(docker ps -a -q)

Remove All "Stopped" Docker Containers and their Volumes
docker rm -v $(docker ps -a -q)

Remove All Docker Containers and their Volumes
docker rm -v -f $(docker ps -a -q)

Remove Dangling Volumes
docker volume rm -f $(docker volume ls -f dangling=true -q)

Remove All Untagged (dangling) Docker Images
docker rmi $(docker images -q -f dangling=true)

SSH Into a Running Docker Container
docker exec -it <container name> bash
