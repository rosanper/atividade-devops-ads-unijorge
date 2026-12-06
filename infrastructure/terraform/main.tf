terraform {
  required_providers {
    docker = {
      source  = "kreuzwerker/docker"
      version = "~> 3.0"
    }
  }
}

# Windows (Docker Desktop): npipe:////./pipe/docker_engine
# Linux/WSL: unix:///var/run/docker.sock
variable "docker_host" {
  type    = string
  default = "npipe:////./pipe/docker_engine"
}

variable "replicas" {
  description = "Quantidade de instâncias da aplicação"
  type        = number
  default     = 1
}

provider "docker" {
  host = var.docker_host
}

# Cria uma instância por réplica (portas 9080, 9081, ...)
resource "docker_container" "bytestore" {
  count   = var.replicas
  name    = "bytestore-tf-${count.index + 1}"
  image   = "bytestore:1.0"
  restart = "unless-stopped"

  ports {
    internal = 8080
    external = 9080 + count.index
  }
}
