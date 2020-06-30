FROM postgres:9.6

# Setup self-signed SSL certificate
COPY ./ca/server.crt /var/lib/postgresql/server.crt
COPY ./ca/server.key /var/lib/postgresql/server.key
COPY ./initdb-customizations.sh /docker-entrypoint-initdb.d/initdb-customizations.sh
RUN chown postgres:postgres /var/lib/postgresql/server.* && \
    chmod 600 /var/lib/postgresql/server.key && \
	chmod +x /docker-entrypoint-initdb.d/initdb-customizations.sh
