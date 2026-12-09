# Wupp Claude Gateway

Este processo roda no computador que já está autenticado no Claude Code oficial. O Android fala somente com este serviço usando HTTP e, opcionalmente, um segredo próprio (`WUPP_GATEWAY_TOKEN`). O login, a sessão e qualquer credencial do Claude continuam sob controle do cliente oficial no computador.

## Executar

Use uma versão recente do Node.js e confirme antes que `claude` funciona no terminal:

```bash
claude --version
export WUPP_GATEWAY_TOKEN='troque-por-um-segredo-longo'
export CLAUDE_WORKDIR="$HOME"
node server.mjs
```

No Wupp, abra `Settings > Claude`, informe o endereço LAN do computador, por exemplo `http://192.168.1.10:8787`, e use o mesmo segredo. Libere a porta apenas na rede doméstica ou coloque o serviço atrás de uma VPN/rede privada. Não encaminhe esta porta diretamente para a internet.

A primeira versão usa uma chamada completa por mensagem. Ela não mantém contexto no processo; o histórico visual fica no Wupp. Streaming, sessões persistentes e seleção de diretório podem ser adicionados depois, mas devem continuar usando o Claude Code oficial localmente.
