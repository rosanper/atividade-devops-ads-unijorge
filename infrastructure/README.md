# Prática 4 – Infraestrutura como Código

Infraestrutura da ByteStore descrita em arquivos, reaproveitando a imagem `bytestore:1.0` da Prática 3.

```text
infrastructure/
├── terraform/main.tf          # contêineres no Docker local
├── ansible/                   # preparação de um servidor Linux
│   ├── inventory.ini
│   └── playbook.yml
├── kubernetes/                # aplicação no Kubernetes
│   ├── configmap.yaml
│   ├── deployment.yaml
│   └── service.yaml
└── evidencias/                # prints da execução
```

## Diagrama

```mermaid
flowchart LR
    img["Imagem Docker<br/>bytestore:1.0"] --> tf["Terraform"]
    img --> an["Ansible"]
    img --> k8s["Kubernetes"]
    tf --> c1["Contêiner(es) Docker<br/>porta 9080+"]
    an --> c2["Servidor Linux<br/>contêiner porta 8080"]
    k8s --> svc["Service :30080"] --> pods["Pods 1 a 10"]
```

## Procedimento 1 – Estrutura

Pasta `infrastructure/` na raiz do repositório, com `terraform/`, `ansible/` e `kubernetes/`.

## Procedimento 2 – Terraform

Cria `replicas` contêineres da imagem. Pré-requisito: Terraform instalado e imagem `bytestore:1.0` construída.

```powershell
cd infrastructure\terraform
terraform init
terraform plan
terraform apply
curl.exe -i http://127.0.0.1:9080/api/produtos
```

Mudar o número de instâncias e destruir tudo:

```powershell
terraform apply -var="replicas=3"
terraform destroy
```

## Procedimento 3 – Ansible

Instala o Docker, constrói a imagem e executa o contêiner. Precisa de Linux ou WSL2 (Ansible não roda nativo no Windows).

```bash
cd infrastructure/ansible
ansible-galaxy collection install community.docker
ansible-playbook -i inventory.ini playbook.yml --ask-become-pass
curl -i http://127.0.0.1:8080/api/produtos
```

Para usar outro servidor, troque o conteúdo do `inventory.ini` por `servidor ansible_host=IP ansible_user=usuario`.

## Procedimento 4 – Kubernetes

| Requisito | Arquivo |
|---|---|
| Réplicas | `deployment.yaml` (`replicas: 1`) |
| Serviço | `service.yaml` (NodePort 30080) |
| Configuração | `configmap.yaml` |
| Disponibilidade | `readinessProbe` e `livenessProbe` no `deployment.yaml` |

Com o Kubernetes do Docker Desktop habilitado:

```powershell
kubectl apply -f infrastructure/kubernetes
kubectl get pods -w
curl.exe -i http://127.0.0.1:30080/api/produtos
```

## Procedimento 5 – Escalabilidade

```powershell
kubectl scale deployment bytestore --replicas=3
kubectl get pods

kubectl scale deployment bytestore --replicas=10
kubectl get pods
```

**Self-healing:** apague um pod e veja o Kubernetes recriá-lo para manter o número de réplicas.

```powershell
kubectl delete pod <nome-do-pod>
kubectl get pods
```

**Auto-scaling:** em vez de escalar manualmente, o HPA ajusta as réplicas conforme a CPU (precisa do metrics-server):

```powershell
kubectl autoscale deployment bytestore --min=1 --max=10 --cpu-percent=70
kubectl get hpa
```

| Conceito | O que acontece |
|---|---|
| Escalabilidade | `kubectl scale` muda de 1 para 3 e para 10 réplicas |
| Self-healing | pod removido ou com falha é recriado automaticamente |
| Auto-scaling | o HPA aumenta ou reduz as réplicas conforme a carga |

> Observação: a aplicação usa H2 em memória, então cada réplica tem seu próprio banco. Em produção seria usado um banco externo compartilhado.

## Limpeza

```powershell
kubectl delete -f infrastructure/kubernetes
cd infrastructure\terraform; terraform destroy
```

## Evidências

Salve em `evidencias/` os prints de: `terraform apply`, `docker ps`, `ansible-playbook` (PLAY RECAP), `kubectl get pods` com 1, 3 e 10 réplicas e o pod sendo recriado.
