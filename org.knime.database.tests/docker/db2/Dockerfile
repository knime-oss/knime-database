FROM ibmcom/db2express-c:10.5.0.5-3.10.0

COPY init.sql /init.sql
COPY entrypoint.sh /entrypoint.sh

RUN \
	useradd knime01 && \
	echo "knime01:password" | chpasswd && \
	chmod 755 /entrypoint.sh && \
	\
	yum updateinfo && yum install dos2unix -y && yum clean all && \
	dos2unix /entrypoint.sh && \
	yum remove dos2unix -y && yum clean all

EXPOSE 50000

ENTRYPOINT ["/entrypoint.sh"]

CMD ["db2start"]