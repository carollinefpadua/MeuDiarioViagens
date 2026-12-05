package br.edu.uemg.meudiarioviagens.Model;

import java.io.Serializable;

//Entidade que representa um registro de viagem.
//Serializable para poder passar o objeto entre telas com Intent.putExtra
public class ViagemModel implements Serializable {

    private Long id;
    private String titulo;
    private String local;
    private String data;          //formato dd/MM/yyyy
    private String observacoes;
    private String caminhoFoto;   //caminho do arquivo .jpg
    private String caminhoAudio;  //caminho do arquivo .m4a
    private Double latitude;      //null quando não tem GPS
    private Double longitude;

    public ViagemModel() {} //construtor vazio

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getLocal() { return local; }
    public void setLocal(String local) { this.local = local; }

    public String getData() { return data; }
    public void setData(String data) { this.data = data; }

    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

    public String getCaminhoFoto() { return caminhoFoto; }
    public void setCaminhoFoto(String caminhoFoto) { this.caminhoFoto = caminhoFoto; }

    public String getCaminhoAudio() { return caminhoAudio; }
    public void setCaminhoAudio(String caminhoAudio) { this.caminhoAudio = caminhoAudio; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public boolean temLocalizacao() {
        return latitude != null && longitude != null;
    }

    @Override
    public String toString() {
        return titulo + " - " + local + " (" + data + ")";
    }
}
