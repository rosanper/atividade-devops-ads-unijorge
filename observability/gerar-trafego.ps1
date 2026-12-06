# Gera tráfego para a ByteStore (produto -> item no carrinho -> checkout).
# Uso: .\gerar-trafego.ps1 [-Porta 8081] [-Repeticoes 100]
param(
    [int]$Porta = 8080,
    [int]$Repeticoes = 100
)

$base = "http://127.0.0.1:$Porta"

$produto = Invoke-RestMethod -Method Post -Uri "$base/api/produtos" `
    -ContentType "application/json" `
    -Body '{"nome":"Mouse","descricao":"Mouse USB","preco":99.90}'

$ok = 0
$erros = 0

for ($i = 1; $i -le $Repeticoes; $i++) {

    Invoke-RestMethod -Method Post -Uri "$base/api/carrinho/itens" `
        -ContentType "application/json" `
        -Body "{`"produtoId`":$($produto.id),`"quantidade`":1}" | Out-Null

    try {
        Invoke-RestMethod -Method Post -Uri "$base/api/carrinho/checkout" | Out-Null
        $ok++
    }
    catch {
        $erros++
    }

    Write-Host "Requisição $i/$Repeticoes - sucesso: $ok, erros: $erros"
    Start-Sleep -Milliseconds 200
}
