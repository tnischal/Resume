package dev.nischal.portfolio.project2.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * One verse (chaupai) document in the {@code chaupais} collection.
 * <p>
 * The original meaning ({@code orgMeaning}) is deliberately NOT mapped: it can never be loaded,
 * serialised or displayed by this application.
 */
@Document(collection = "chaupais")
public class Chaupai {

    @Id
    private String id;
    private Integer searchId;
    private String chaupai;
    /** The verse in Roman letters (transliteration). */
    private String chaupaiInEnglish;
    /** The verse in Gujarati script. */
    private String chaupaiInGujarati;
    private Integer bookId;
    private String bookName;
    private Integer prakaranId;
    private String prakaranName;
    private Integer chaupaiId;
    private String englishMeaning;
    private String hindiMeaning;
    private String nepaliMeaning;
    private String gujaratiMeaning;
    /** Longer explanation (commentary) of the verse, one per language. Shown after the meaning. */
    private String englishExplanation;
    private String nepaliExplanation;
    private String hindiExplanation;
    private String gujaratiExplanation;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Integer getSearchId() { return searchId; }
    public void setSearchId(Integer searchId) { this.searchId = searchId; }
    public String getChaupai() { return chaupai; }
    public void setChaupai(String chaupai) { this.chaupai = chaupai; }
    public String getChaupaiInEnglish() { return chaupaiInEnglish; }
    public void setChaupaiInEnglish(String chaupaiInEnglish) { this.chaupaiInEnglish = chaupaiInEnglish; }
    public String getChaupaiInGujarati() { return chaupaiInGujarati; }
    public void setChaupaiInGujarati(String chaupaiInGujarati) { this.chaupaiInGujarati = chaupaiInGujarati; }
    public Integer getBookId() { return bookId; }
    public void setBookId(Integer bookId) { this.bookId = bookId; }
    public String getBookName() { return bookName; }
    public void setBookName(String bookName) { this.bookName = bookName; }
    public Integer getPrakaranId() { return prakaranId; }
    public void setPrakaranId(Integer prakaranId) { this.prakaranId = prakaranId; }
    public String getPrakaranName() { return prakaranName; }
    public void setPrakaranName(String prakaranName) { this.prakaranName = prakaranName; }
    public Integer getChaupaiId() { return chaupaiId; }
    public void setChaupaiId(Integer chaupaiId) { this.chaupaiId = chaupaiId; }
    public String getEnglishMeaning() { return englishMeaning; }
    public void setEnglishMeaning(String englishMeaning) { this.englishMeaning = englishMeaning; }
    public String getHindiMeaning() { return hindiMeaning; }
    public void setHindiMeaning(String hindiMeaning) { this.hindiMeaning = hindiMeaning; }
    public String getGujaratiMeaning() { return gujaratiMeaning; }
    public void setGujaratiMeaning(String gujaratiMeaning) { this.gujaratiMeaning = gujaratiMeaning; }
    public String getNepaliMeaning() { return nepaliMeaning; }
    public void setNepaliMeaning(String nepaliMeaning) { this.nepaliMeaning = nepaliMeaning; }
    public String getEnglishExplanation() { return englishExplanation; }
    public void setEnglishExplanation(String englishExplanation) { this.englishExplanation = englishExplanation; }
    public String getNepaliExplanation() { return nepaliExplanation; }
    public void setNepaliExplanation(String nepaliExplanation) { this.nepaliExplanation = nepaliExplanation; }
    public String getHindiExplanation() { return hindiExplanation; }
    public void setHindiExplanation(String hindiExplanation) { this.hindiExplanation = hindiExplanation; }
    public String getGujaratiExplanation() { return gujaratiExplanation; }
    public void setGujaratiExplanation(String gujaratiExplanation) { this.gujaratiExplanation = gujaratiExplanation; }
}
