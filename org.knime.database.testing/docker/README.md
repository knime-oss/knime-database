DOCKER COMPOSER

Databases UP
docker-compose.exe up -d

Databases DOWN
docker-compose.exe down


DOCKER CHEAT SHEET

Delete All Stopped Docker Containers
docker rm $(docker ps -a -q)

Delete All Docker Containers
docker rm -f $(docker ps -a -q)

Delete All Untagged (dangling) Docker Images
docker rmi $(docker images -q -f dangling=true)

Remove Dangling Volumes
docker volume rm -f $(docker volume ls -f dangling=true -q)

SSH Into a Running Docker Container
docker exec -it <container name> bash

