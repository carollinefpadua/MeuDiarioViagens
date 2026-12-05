# ✈️ Meu Diário de Viagens

**Programação III — Desenvolvimento Android · UEMG Passos · 2º semestre de 2026**

Aplicativo para registrar locais visitados, com **fotografia**, **localização GPS**, **data**, **observações** e **áudio**, e ver todas as viagens em um **mapa**.

> 📁 `MeuDiarioViagens/` · 📦 `br.edu.uemg.meudiarioviagens` · ☕ Java · SDK 23 / 36

---

## 📱 Recursos do equipamento usados

| Recurso | Onde | Como |
|---|---|---|
| 📷 Câmera | Tela de cadastro | `MediaStore.ACTION_IMAGE_CAPTURE` + `FileProvider` (salva `FOTO_yyyyMMdd_HHmmss.jpg`) |
| 📍 GPS | Tela de cadastro | `LocationManager` (`GPS_PROVIDER` / `NETWORK_PROVIDER`) |
| 🌐 Internet | Cadastro e mapa | `Geocoder` (coordenadas → cidade) e mapa OpenStreetMap com **osmdroid** |
| 🎤 Microfone | Tela de cadastro | `MediaRecorder` grava observação em áudio (`.m4a`), `MediaPlayer` reproduz |
| 🔄 Giroscópio | Tela inicial | `SensorManager` + `Sensor.TYPE_GYROSCOPE`: girar o celular rápido abre uma nova viagem |
| 🔔 Notificação | Ao salvar | `NotificationChannel` + `PendingIntent` |
| 🛢️ SQLite | Todo o app | `SQLiteOpenHelper` com padrão **DAO** (CRUD completo) |

---

## 🗺️ Telas

| # | Tela (Activity) | Elementos | Navegação |
|:-:|---|---|---|
| 1 | **Minhas viagens** (`MainActivity`) | Lista com miniatura, título, local e data · botão **Ver mapa** · botão **+ Nova viagem** | Toque → Detalhe · Toque longo → Excluir · Giro do celular → Nova viagem |
| 2 | **Nova / Editar viagem** (`Viagem`) | Foto + **Tirar foto** · Título · Local · Data (abre calendário) · **Pegar minha localização** · Observações · **Gravar áudio** / **Ouvir áudio** · **Salvar** | Salvar → volta para a lista |
| 3 | **Detalhe** (`DetalheViagem`) | Foto grande · data e local · coordenadas · observações · **Ouvir áudio** · mini mapa com marcador · **Editar** / **Excluir** | Editar → Tela 2 · Excluir → lista |
| 4 | **Mapa das viagens** (`Mapa`) | Mapa OpenStreetMap com um marcador por viagem | Toque no marcador mostra o nome; segundo toque abre o Detalhe |

🎨 **Cores:** verde-petróleo `#0F6E56` (barras e botões de contorno), coral `#D85A30` (botão principal), verde-claro `#9FE1CB` (fundo das fotos).

---

## 🗃️ Arquitetura (Model + DAO)

```
br.edu.uemg.meudiarioviagens
├── MainActivity.java        → lista de viagens, menu de contexto e giroscópio
├── Viagem.java              → cadastro/edição: câmera, GPS, Geocoder, microfone, notificação
├── DetalheViagem.java       → detalhe com mini mapa e áudio
├── Mapa.java                → mapa com todas as viagens (osmdroid)
├── ViagensAdapter.java      → adapter da lista (miniatura + textos)
├── Imagens.java             → carrega fotos reduzidas (evita falta de memória)
├── Model/ViagemModel.java   → entidade (Serializable)
└── DAO/ViagensDAO.java      → acesso ao SQLite (CRUD)
```

**🛢️ Tabela `viagens`** (banco `diarioviagens`)

| Coluna | Tipo |
|---|---|
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` |
| `titulo` | `TEXT NOT NULL` |
| `local` | `TEXT NOT NULL` |
| `data` | `TEXT NOT NULL` (dd/MM/yyyy) |
| `observacoes` | `TEXT` |
| `caminho_foto` | `TEXT` |
| `caminho_audio` | `TEXT` |
| `latitude` | `REAL` |
| `longitude` | `REAL` |

---

## 🔐 Permissões

`CAMERA`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `RECORD_AUDIO`, `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`.
As permissões perigosas são pedidas **em tempo de execução**, na hora em que o recurso é usado.

---

## ▶️ Como executar

1. No **Android Studio**, use **File › Open** e selecione a pasta `MeuDiarioViagens/`.
2. Aguarde o *Gradle Sync* baixar as dependências.
3. Rode em um **celular físico** (recomendado, para testar câmera, GPS, microfone e giroscópio) ou no emulador.
4. Clique em **Run** (`Shift + F10`).

> 💡 No emulador: a localização se define em **Extended controls › Location**, e o giroscópio em **Extended controls › Virtual sensors**.

---

## 🛠️ Tecnologias

Java · Android Studio · Gradle Kotlin DSL com Version Catalog · AGP 8.13.2 · AppCompat · Material Components · osmdroid 6.1.10 · SQLite
