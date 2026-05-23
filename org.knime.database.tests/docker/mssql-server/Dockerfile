FROM mcr.microsoft.com/mssql/server:2025-latest

ENV LANG en_US.UTF-8
ENV LANGUAGE en_US:en
ENV LC_ALL en_US.UTF-8

USER root
ADD entrypoint.sh /
ADD init.sh /

RUN \
	apt-get update && apt-get install -y dos2unix && \
	chmod +x /entrypoint.sh && dos2unix /entrypoint.sh && \
	chmod +x /init.sh && dos2unix /init.sh && \
	apt-get --purge remove -y dos2unix && rm -rf /var/lib/apt/lists/*

USER mssql

EXPOSE 1433

ENTRYPOINT ["/entrypoint.sh"]
