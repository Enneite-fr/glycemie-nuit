# Site de Glycémie Nuit

Page de présentation pour https://glycemie-nuit.enneite.fr : du HTML et du CSS, sans JavaScript, sans compilation et sans appel à un autre serveur.

## Avec un nginx déjà en place dans Docker

1. Monter `public/` dans le conteneur, sur `/srv/sites/glycemie-nuit`, en lecture seule.
2. Monter `nginx/glycemie-nuit.conf` dans `/etc/nginx/conf.d/`.
3. Vérifier puis recharger : `docker exec <conteneur> nginx -t`, puis `docker exec <conteneur> nginx -s reload`. Si les montages viennent d'être ajoutés, recréer d'abord le conteneur.

## Avec un nouveau conteneur

```
cd site
docker compose up -d
curl -H "Host: glycemie-nuit.enneite.fr" http://localhost:8080/
```

Le port se change avec la variable `SITES_PORT`. Le conteneur répond en HTTP : le HTTPS est à la charge du reverse proxy placé devant (Traefik, Caddy, Nginx Proxy Manager…), qui doit transmettre le nom de domaine d'origine dans l'en-tête `Host`.

## Ajouter un autre site

1. Copier `nginx/glycemie-nuit.conf` sous un autre nom, puis changer `server_name` et `root`.
2. Ajouter une ligne `volumes` dans `compose.yaml` pour monter ses fichiers dans `/srv/sites/<nom>`.
3. Lancer `docker compose up -d`, puis `docker compose exec sites nginx -s reload`.

## DNS

Créer un enregistrement `glycemie-nuit` dans la zone `enneite.fr`, vers le serveur (A, AAAA ou CNAME).

La police Roboto est sous licence libre, dans `public/roboto-licence.txt`.
